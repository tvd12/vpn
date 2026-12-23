package filter

import (
	"strconv"
	"strings"
)

type portRange struct {
	from uint16
	to   uint16
}

type PortSet struct {
	all    bool
	ranges []portRange
}

func ParsePorts(values []string) PortSet {
	var set PortSet
	for _, value := range values {
		value = strings.TrimSpace(value)
		if value == "*" {
			return PortSet{all: true}
		}
		bounds := strings.SplitN(value, "-", 2)
		from, err := strconv.Atoi(strings.TrimSpace(bounds[0]))
		if err != nil {
			continue
		}
		to := from
		if len(bounds) == 2 {
			if to, err = strconv.Atoi(strings.TrimSpace(bounds[1])); err != nil {
				continue
			}
		}
		if from < 1 || to > 65535 || from > to {
			continue
		}
		set.ranges = append(set.ranges, portRange{from: uint16(from), to: uint16(to)})
	}
	return set
}

func (s PortSet) IsEmpty() bool {
	return !s.all && len(s.ranges) == 0
}

func (s PortSet) Contains(port uint16) bool {
	if s.all {
		return true
	}
	for _, item := range s.ranges {
		if port >= item.from && port <= item.to {
			return true
		}
	}
	return false
}
